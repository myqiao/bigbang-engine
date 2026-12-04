program Prei_30;

uses
  Forms,
  Rei_30 in 'REI_30.PAS' {Rei40_30};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_30, Rei40_30);
  Application.Run;
end.
