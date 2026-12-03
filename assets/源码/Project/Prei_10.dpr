program Prei_10;

uses
  Forms,
  Rei_10 in 'REI_10.PAS' {Rei40_10};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_10, Rei40_10);
  Application.Run;
end.
