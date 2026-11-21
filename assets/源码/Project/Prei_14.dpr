program Prei_14;

uses
  Forms,
  Rei_14 in 'REI_14.PAS' {Rei40_14};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_14, Rei40_14);
  Application.Run;
end.
